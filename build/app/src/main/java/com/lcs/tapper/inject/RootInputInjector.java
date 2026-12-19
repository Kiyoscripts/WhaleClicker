package com.lcs.tapper.inject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Legacy root backend: the existing {@code Runtime.exec(new String[]{"su","-c",cmd}).waitFor()} path
 * (mirrors {@code TapService.suExec} / {@code rootTap} / {@code rootSwipe}). Kept behind the
 * {@link InputInjector} interface as a fallback so the integration step can route the old root calls
 * through the factory.
 *
 * <p><b>Not the preferred path.</b> {@code su}/root is the most exposed option: LIAPP probes
 * {@code ACCESS_SUPERUSER} and Hercules reports {@code IsRootedDevice}. Prefer Shizuku (uid 2000).</p>
 *
 * <p><b>[WAVE4] Unreachable by design.</b> {@link InputInjectorFactory} no longer constructs this
 * class from any {@link InputInjectorFactory.Preference} (root was removed from the runtime path).
 * Kept in the tree for reference only.</p>
 */
public final class RootInputInjector implements InputInjector {

    private static final long TIMEOUT_MS = 3000L;

    /** Cached root-detection result; {@code null} until first probed. */
    private volatile Boolean cachedRooted;

    @Override
    public Backend backend() {
        return Backend.ROOT;
    }

    @Override
    public boolean isReady() {
        return probeRoot();
    }

    @Override
    public String readinessDetail() {
        return probeRoot() ? "root available (su -> uid 0)" : "su not available";
    }

    @Override
    public boolean tap(int x, int y, long durationMs) {
        if (durationMs > 0) {
            return exec("input swipe " + x + " " + y + " " + x + " " + y + " " + durationMs);
        }
        return exec("input tap " + x + " " + y);
    }

    @Override
    public boolean swipe(int x1, int y1, int x2, int y2, long durationMs) {
        return exec("input swipe " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + durationMs);
    }

    @Override
    public boolean key(int keyCode) {
        return exec("input keyevent " + keyCode);
    }

    @Override
    public void close() {
        // nothing persistent to release
    }

    /** Force re-detection of root on the next {@link #isReady()} call. */
    public void invalidate() {
        cachedRooted = null;
    }

    private boolean probeRoot() {
        Boolean cached = cachedRooted;
        if (cached != null) {
            return cached;
        }
        boolean rooted = false;
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"su", "-c", "id"});
            // Read to a short timeout; `su` on a non-rooted device fails fast.
            p.waitFor(TIMEOUT_MS, TimeUnit.MILLISECONDS);
            StringBuilder out = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    out.append(line);
                }
            }
            rooted = out.toString().contains("uid=0");
        } catch (Throwable t) {
            rooted = false;
        } finally {
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
        cachedRooted = rooted;
        return rooted;
    }

    private boolean exec(String inner) {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"su", "-c", inner});
            return p.waitFor() == 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
